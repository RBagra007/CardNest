package com.cardnest.vault.domain.model

import java.time.LocalDate
import kotlin.math.min

/**
 * Pure-Kotlin offline financial calculators:
 * - Installment-by-installment EMI / Loan amortization schedule with Paid/Unpaid state
 * - India-specific Foreclosure + 18% GST Estimator
 * - Card Net-Value (ROI) Calculator
 * - Forex Markup + 18% GST Comparison Helper
 */
data class InstallmentRow(
    val number: Int,
    val dueDate: LocalDate,
    val openingBalance: Double,
    val emiAmount: Double,
    val principalPart: Double,
    val interestPart: Double,
    val closingBalance: Double,
    val isPaid: Boolean
)

data class ForeclosureEstimate(
    val remainingPrincipal: Double,
    val foreclosurePercent: Double,
    val foreclosureCharge: Double,
    val gstOnCharge: Double,
    val totalClosureCost: Double,
    val remainingScheduledPayments: Double,
    val netSavings: Double
) {
    val isWorthClosing: Boolean get() = netSavings > 0.0
}

enum class RoiRecommendation(val label: String) {
    KEEP("Strong Value • Keep"),
    REVIEW("Break-Even • Review"),
    CLOSE_OR_LTF("Negative ROI • Request LTF / Close")
}

data class CardRoiSummary(
    val cardId: Long,
    val cardName: String,
    val annualFeeBase: Double,
    val effectiveFeeWithGst: Double,
    val isFeeWaived: Boolean,
    val rewardsValue: Double,
    val cashbackValue: Double,
    val loungeValue: Double,
    val totalBenefits: Double,
    val netAnnualValue: Double,
    val recommendation: RoiRecommendation
)

data class ForexCardQuote(
    val card: CreditCard,
    val baseAmountInr: Double,
    val markupPercent: Double,
    val markupFee: Double,
    val gstOnMarkup: Double,
    val totalExtraFee: Double,
    val totalPayable: Double
)

object FinanceCalculators {

    const val GST_RATE = 0.18

    fun parsePaidInstallmentsCsv(csv: String): Set<Int> {
        if (csv.isBlank()) return emptySet()
        return csv.split(',')
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it > 0 }
            .toSet()
    }

    fun formatPaidInstallmentsCsv(indices: Set<Int>): String {
        return indices.filter { it > 0 }.sorted().joinToString(",")
    }

    /**
     * Builds the full month-by-month installment table for a Card EMI or Loan.
     * Supports both No-Cost / 0% EMIs and reducing-balance interest plans.
     */
    fun buildInstallmentSchedule(
        totalMonths: Int,
        monthlyEmi: Double,
        principalAmount: Double,
        annualInterestRatePercent: Double,
        firstEmiDate: LocalDate?,
        dueDay: Int,
        paidSet: Set<Int>,
        fallbackPaidCount: Int = 0
    ): List<InstallmentRow> {
        val count = totalMonths.coerceAtLeast(1)
        val effectivePaid = if (paidSet.isNotEmpty()) {
            paidSet
        } else {
            (1..fallbackPaidCount.coerceIn(0, count)).toSet()
        }

        val startDate = firstEmiDate ?: run {
            val now = LocalDate.now()
            val safeDay = dueDay.coerceIn(1, 28)
            val base = now.withDayOfMonth(safeDay)
            if (fallbackPaidCount > 0) base.minusMonths(fallbackPaidCount.toLong()) else base
        }

        val hasPrincipal = principalAmount > 0.01
        val monthlyRate = (annualInterestRatePercent.coerceAtLeast(0.0) / 12.0) / 100.0
        var balance = if (hasPrincipal) principalAmount else (monthlyEmi * count)
        val rows = ArrayList<InstallmentRow>(count)

        for (i in 1..count) {
            val opening = balance.coerceAtLeast(0.0)
            val interest = if (hasPrincipal && monthlyRate > 0.0) {
                (opening * monthlyRate).coerceAtLeast(0.0)
            } else {
                0.0
            }
            val emi = if (i == count && hasPrincipal && monthlyRate > 0.0 && opening + interest < monthlyEmi) {
                opening + interest
            } else {
                monthlyEmi.coerceAtLeast(0.0)
            }
            val principalPart = if (i == count && hasPrincipal) {
                opening
            } else {
                min(opening, (emi - interest).coerceAtLeast(0.0))
            }
            val closing = (opening - principalPart).coerceAtLeast(0.0)

            rows.add(
                InstallmentRow(
                    number = i,
                    dueDate = startDate.plusMonths((i - 1).toLong()),
                    openingBalance = opening,
                    emiAmount = emi,
                    principalPart = principalPart,
                    interestPart = interest,
                    closingBalance = closing,
                    isPaid = effectivePaid.contains(i)
                )
            )
            balance = closing
        }
        return rows
    }

    /**
     * Estimates early closure cost with Indian bank foreclosure charge + 18% GST.
     */
    fun estimateForeclosure(
        remainingPrincipal: Double,
        foreclosurePercent: Double,
        remainingEmisTotal: Double
    ): ForeclosureEstimate {
        val principal = remainingPrincipal.coerceAtLeast(0.0)
        val pct = foreclosurePercent.coerceIn(0.0, 20.0)
        val charge = principal * (pct / 100.0)
        val gst = charge * GST_RATE
        val totalClosure = principal + charge + gst
        val scheduled = remainingEmisTotal.coerceAtLeast(0.0)
        val savings = scheduled - totalClosure

        return ForeclosureEstimate(
            remainingPrincipal = principal,
            foreclosurePercent = pct,
            foreclosureCharge = charge,
            gstOnCharge = gst,
            totalClosureCost = totalClosure,
            remainingScheduledPayments = scheduled,
            netSavings = savings
        )
    }

    fun calculateCardRoi(card: CreditCard): CardRoiSummary {
        val isFeeWaived = card.isLifetimeFree ||
            (card.feeWaiverTarget > 0.0 && card.annualSpendProgress >= card.feeWaiverTarget)
        val feeWithGst = if (isFeeWaived) 0.0 else card.annualFee.coerceAtLeast(0.0) * (1.0 + GST_RATE)
        val rewards = card.rewardValueInr
        val cashback = card.annualCashbackEarned.coerceAtLeast(0.0)
        val lounge = (card.domesticLoungeUsed.coerceAtLeast(0) * card.domesticLoungeValueInr.coerceAtLeast(0.0)) +
            (card.intlLoungeUsed.coerceAtLeast(0) * card.intlLoungeValueInr.coerceAtLeast(0.0))
        val benefits = rewards + cashback + lounge
        val net = benefits - feeWithGst

        val rec = when {
            card.isLifetimeFree || isFeeWaived -> RoiRecommendation.KEEP
            net >= 0.0 -> RoiRecommendation.KEEP
            net >= -500.0 -> RoiRecommendation.REVIEW
            else -> RoiRecommendation.CLOSE_OR_LTF
        }

        return CardRoiSummary(
            cardId = card.id,
            cardName = "${card.nickname} (${card.bankName})",
            annualFeeBase = card.annualFee.coerceAtLeast(0.0),
            effectiveFeeWithGst = feeWithGst,
            isFeeWaived = isFeeWaived,
            rewardsValue = rewards,
            cashbackValue = cashback,
            loungeValue = lounge,
            totalBenefits = benefits,
            netAnnualValue = net,
            recommendation = rec
        )
    }

    fun compareForexCards(cards: List<CreditCard>, amountInr: Double): List<ForexCardQuote> {
        val base = amountInr.coerceAtLeast(0.0)
        return cards
            .filter { it.isActive }
            .map { card ->
                val pct = card.forexMarkupPercent.coerceIn(0.0, 10.0)
                val markupFee = base * (pct / 100.0)
                val gst = markupFee * GST_RATE
                val totalExtra = markupFee + gst
                ForexCardQuote(
                    card = card,
                    baseAmountInr = base,
                    markupPercent = pct,
                    markupFee = markupFee,
                    gstOnMarkup = gst,
                    totalExtraFee = totalExtra,
                    totalPayable = base + totalExtra
                )
            }
            .sortedBy { it.totalExtraFee }
    }
}
