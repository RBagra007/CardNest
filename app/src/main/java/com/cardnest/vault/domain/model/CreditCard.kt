package com.cardnest.vault.domain.model

import java.time.LocalDate
import java.time.YearMonth

/**
 * Utilization color thresholds specified by product requirements:
 * - HEALTHY: < 30% (Green)
 * - CAUTION: 30% – 50% (Amber)
 * - HIGH:    > 50% (Red)
 */
enum class UtilizationLevel {
    HEALTHY,
    CAUTION,
    HIGH
}

data class UtilizationSummary(
    val totalLimit: Double,
    val totalBilled: Double,
    val totalUnbilled: Double
) {
    val totalUsed: Double get() = (totalBilled + totalUnbilled).coerceAtLeast(0.0)
    val availableCredit: Double get() = (totalLimit - totalUsed).coerceAtLeast(0.0)
    val utilizationRatio: Double
        get() = if (totalLimit > 0.0) (totalUsed / totalLimit).coerceAtLeast(0.0) else 0.0
    val utilizationPercent: Double get() = utilizationRatio * 100.0
    val level: UtilizationLevel
        get() = when {
            utilizationPercent < 30.0 -> UtilizationLevel.HEALTHY
            utilizationPercent <= 50.0 -> UtilizationLevel.CAUTION
            else -> UtilizationLevel.HIGH
        }

    /**
     * Exact amount to pay before statement generation to bring overall utilization down to 29%.
     * Returns 0.0 when already healthy (<30%).
     */
    val amountToReachHealthyUtilization: Double
        get() {
            if (totalLimit <= 0.0 || utilizationPercent < 30.0) return 0.0
            val targetBalance = totalLimit * 0.29
            return (totalUsed - targetBalance).coerceAtLeast(0.0)
        }

    companion object {
        fun fromCards(cards: List<CreditCard>): UtilizationSummary {
            val activeCards = cards.filter { it.isActive }
            return UtilizationSummary(
                totalLimit = activeCards.sumOf { it.creditLimit },
                totalBilled = activeCards.sumOf { it.billedBalance },
                totalUnbilled = activeCards.sumOf { it.unbilledBalance }
            )
        }
    }
}

/**
 * Domain model for a credit card.
 * `cvv` is strictly optional, encrypted inside SQLCipher, masked by default, and never scanned by OCR.
 */
data class CreditCard(
    val id: Long = 0L,
    val nickname: String,
    val bankName: String,
    val variantName: String = "",
    val network: CardNetwork,
    val cardholderName: String,
    val cardNumber: String,
    val lastFour: String,
    val cvv: String = "",
    val expiryMonth: Int,
    val expiryYear: Int,
    val statementDay: Int,
    val graceDaysAfterStatement: Int = 20,
    val autoCalcDueDate: Boolean = true,
    val dueDay: Int,
    val nextDueDate: LocalDate,
    val lastPaidDate: LocalDate? = null,
    val previousDueDate: LocalDate? = null,
    val previousBilledBalance: Double? = null,
    val creditLimit: Double,
    val billedBalance: Double = 0.0,
    val unbilledBalance: Double = 0.0,
    val isLifetimeFree: Boolean = false,
    val annualFee: Double = 0.0,
    val annualFeeDate: LocalDate? = null,
    val feeWaiverTarget: Double = 0.0,
    val annualSpendProgress: Double = 0.0,
    val isActive: Boolean = true,
    val colorPreset: CardColorPreset = CardColorPreset.MIDNIGHT_VAULT,
    val loungeAccessNotes: String = "",
    val benefitsNotes: String = "",
    val rewardMilestones: String = "",
    val customerCareNumber: String = "",
    val bestCategory: String = "General",
    val rewardPoints: Long = 0L,
    val pointValueInr: Double = 0.25,
    val rewardExpiryDate: LocalDate? = null,
    val domesticLoungeTotal: Int = 0,
    val domesticLoungeUsed: Int = 0,
    val intlLoungeTotal: Int = 0,
    val intlLoungeUsed: Int = 0,
    val loungeResetPeriod: String = "Quarterly",
    val forexMarkupPercent: Double = 3.5,
    val monthlySpendCap: Double = 0.0,
    val currentMonthSpend: Double = 0.0,
    val spendCapYearMonth: String = "",
    val annualCashbackEarned: Double = 0.0,
    val domesticLoungeValueInr: Double = 1000.0,
    val intlLoungeValueInr: Double = 2500.0
) {
    val effectiveCurrentMonthSpend: Double
        get() = if (spendCapYearMonth == YearMonth.now().toString()) {
            currentMonthSpend.coerceAtLeast(0.0)
        } else {
            0.0
        }

    val hasSpendCap: Boolean get() = monthlySpendCap > 0.0

    val spendCapPercent: Double
        get() = if (monthlySpendCap > 0.0) {
            (effectiveCurrentMonthSpend / monthlySpendCap) * 100.0
        } else {
            0.0
        }

    val spendCapRatio: Float
        get() = (spendCapPercent / 100.0).toFloat().coerceIn(0f, 1f)

    val isSpendCapWarning: Boolean get() = hasSpendCap && spendCapPercent in 80.0..<100.0

    val isSpendCapExceeded: Boolean get() = hasSpendCap && spendCapPercent >= 100.0

    val roiSummary: CardRoiSummary get() = FinanceCalculators.calculateCardRoi(this)

    val rewardValueInr: Double get() = (rewardPoints * pointValueInr).coerceAtLeast(0.0)

    val daysUntilRewardExpiry: Long?
        get() = rewardExpiryDate?.let { BillingCycleCalculator.daysUntil(it) }

    val hasLoungeQuota: Boolean get() = domesticLoungeTotal > 0 || intlLoungeTotal > 0

    val domesticLoungeLeft: Int get() = (domesticLoungeTotal - domesticLoungeUsed).coerceAtLeast(0)

    val intlLoungeLeft: Int get() = (intlLoungeTotal - intlLoungeUsed).coerceAtLeast(0)

    val amountToReachHealthyUtilization: Double
        get() {
            if (creditLimit <= 0.0 || utilizationPercent < 30.0) return 0.0
            val targetBalance = creditLimit * 0.29
            return (totalOutstanding - targetBalance).coerceAtLeast(0.0)
        }

    val canRevertToUnpaid: Boolean
        get() = BillingCycleCalculator.canStepBillUnpaid(
            currentDueDate = nextDueDate,
            dueDay = dueDay,
            previousDueDate = previousDueDate
        )

    val hasCvv: Boolean get() = cvv.isNotBlank()

    val maskedCvv: String get() = if (cvv.isNotBlank()) "•".repeat(cvv.length) else "Not saved"
    val totalOutstanding: Double get() = (billedBalance + unbilledBalance).coerceAtLeast(0.0)

    val utilizationPercent: Double
        get() = if (creditLimit > 0.0) ((totalOutstanding / creditLimit) * 100.0).coerceAtLeast(0.0) else 0.0

    val utilizationLevel: UtilizationLevel
        get() = when {
            utilizationPercent < 30.0 -> UtilizationLevel.HEALTHY
            utilizationPercent <= 50.0 -> UtilizationLevel.CAUTION
            else -> UtilizationLevel.HIGH
        }

    val formattedExpiry: String
        get() = "%02d/%02d".format(expiryMonth.coerceIn(1, 12), expiryYear % 100)

    val maskedNumber: String
        get() = when (network) {
            CardNetwork.AMEX -> "•••• •••••• •$lastFour"
            else -> "•••• •••• •••• $lastFour"
        }

    val formattedFullNumber: String
        get() {
            val digits = cardNumber.filter(Char::isDigit)
            return if (network == CardNetwork.AMEX && digits.length == 15) {
                "${digits.substring(0, 4)} ${digits.substring(4, 10)} ${digits.substring(10, 15)}"
            } else {
                digits.chunked(4).joinToString(" ")
            }
        }

    val daysUntilDue: Long
        get() = BillingCycleCalculator.daysUntil(nextDueDate)

    val nextStatementDate: LocalDate
        get() = BillingCycleCalculator.computeNextStatementDate(statementDay)

    val daysUntilNextStatement: Long
        get() = BillingCycleCalculator.daysUntil(nextStatementDate)

    /**
     * Interest-free credit period (in days) if a purchase is made on this card today.
     */
    val interestFreeDaysToday: Long
        get() = BillingCycleCalculator.interestFreeDaysIfSpentToday(statementDay, graceDaysAfterStatement)

    val expiryDate: LocalDate
        get() = BillingCycleCalculator.cardExpiryDate(expiryMonth, expiryYear)

    val daysUntilExpiry: Long
        get() = BillingCycleCalculator.daysUntil(expiryDate)

    val daysUntilAnnualFee: Long?
        get() = if (isLifetimeFree) null else annualFeeDate?.let { BillingCycleCalculator.daysUntil(it) }

    val feeBadgeLabel: String
        get() = if (isLifetimeFree) "LTF" else "Fee"

    val feeWaiverProgressRatio: Float
        get() = if (!isLifetimeFree && feeWaiverTarget > 0.0) {
            (annualSpendProgress / feeWaiverTarget).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }

    val remainingForFeeWaiver: Double
        get() = if (isLifetimeFree) 0.0 else (feeWaiverTarget - annualSpendProgress).coerceAtLeast(0.0)

    val displayCategory: String
        get() = if (variantName.isNotBlank()) "$bankName • $variantName" else bankName
}

data class EmiReminder(
    val id: Long = 0L,
    val cardId: Long,
    val name: String,
    val monthlyAmount: Double,
    val principalAmount: Double = 0.0,
    val interestRatePercent: Double = 0.0,
    val processingFee: Double = 0.0,
    val firstEmiDate: LocalDate? = null,
    val dueDay: Int,
    val totalMonths: Int = 1,
    val paidMonths: Int = 0,
    val remainingMonths: Int,
    val lastPaidYearMonth: String? = null,
    val foreclosureChargePercent: Double = 3.0,
    val paidInstallmentsCsv: String = "",
    val notes: String = ""
) {
    val paidInstallmentsSet: Set<Int>
        get() = FinanceCalculators.parsePaidInstallmentsCsv(paidInstallmentsCsv)

    val effectiveTotalMonths: Int get() = maxOf(1, totalMonths, paidMonths + remainingMonths)

    val effectivePaidMonths: Int
        get() = maxOf(paidMonths, effectiveTotalMonths - remainingMonths.coerceAtLeast(0))
            .coerceIn(0, effectiveTotalMonths)

    val isPaidForCurrentMonth: Boolean
        get() = lastPaidYearMonth == YearMonth.now().toString()

    val isCompleted: Boolean get() = remainingMonths <= 0

    val hasAnyPaid: Boolean get() = effectivePaidMonths > 0 || lastPaidYearMonth != null

    val progressRatio: Float
        get() = (effectivePaidMonths.toFloat() / effectiveTotalMonths.toFloat()).coerceIn(0f, 1f)

    val endDate: LocalDate?
        get() = firstEmiDate?.plusMonths((effectiveTotalMonths - 1).coerceAtLeast(0).toLong())

    val totalPayable: Double
        get() = (monthlyAmount * effectiveTotalMonths) + processingFee.coerceAtLeast(0.0)

    val totalRemainingPayable: Double
        get() = (monthlyAmount * remainingMonths.coerceAtLeast(0)).coerceAtLeast(0.0)

    val totalInterestCost: Double
        get() = if (principalAmount > 0.0) {
            ((monthlyAmount * effectiveTotalMonths) - principalAmount).coerceAtLeast(0.0)
        } else {
            0.0
        }

    val nextDueDate: LocalDate
        get() {
            firstEmiDate?.let { start ->
                val targetIndex = effectivePaidMonths.coerceAtMost(effectiveTotalMonths - 1)
                return start.plusMonths(targetIndex.toLong())
            }
            val now = LocalDate.now()
            val thisMonthDue = BillingCycleCalculator.safeDateInMonth(YearMonth.from(now), dueDay)
            return if (isPaidForCurrentMonth || thisMonthDue.isBefore(now)) {
                BillingCycleCalculator.safeDateInMonth(YearMonth.from(now).plusMonths(1), dueDay)
            } else {
                thisMonthDue
            }
        }
}
