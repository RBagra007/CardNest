package com.cardnest.vault.domain.model

import java.time.LocalDate
import java.time.YearMonth

enum class LoanType(val displayName: String) {
    CARD_LOAN("Loan on Card"),
    PERSONAL("Personal Loan"),
    HOME("Home Loan"),
    AUTO("Car / Bike Loan"),
    EDUCATION("Education Loan"),
    GOLD("Gold Loan"),
    OTHER("Other Loan");

    companion object {
        fun fromKey(key: String?): LoanType {
            return entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: OTHER
        }
    }
}

data class Loan(
    val id: Long = 0L,
    val name: String,
    val lenderName: String,
    val loanType: LoanType = LoanType.PERSONAL,
    val linkedCardId: Long? = null,
    val principalAmount: Double,
    val interestRatePercent: Double = 0.0,
    val processingFee: Double = 0.0,
    val monthlyEmi: Double,
    val firstEmiDate: LocalDate? = null,
    val dueDay: Int = 5,
    val totalMonths: Int,
    val paidMonths: Int = 0,
    val remainingMonths: Int,
    val outstandingBalance: Double,
    val lastPaidYearMonth: String? = null,
    val foreclosureChargePercent: Double = 2.0,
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
        get() = (monthlyEmi * effectiveTotalMonths) + processingFee.coerceAtLeast(0.0)

    val totalInterestCost: Double
        get() = if (principalAmount > 0.0) {
            ((monthlyEmi * effectiveTotalMonths) - principalAmount).coerceAtLeast(0.0)
        } else {
            0.0
        }

    val totalRemainingPayable: Double
        get() = (monthlyEmi * remainingMonths.coerceAtLeast(0)).coerceAtLeast(0.0)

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

    val daysUntilDue: Long
        get() = BillingCycleCalculator.daysUntil(nextDueDate)
}
