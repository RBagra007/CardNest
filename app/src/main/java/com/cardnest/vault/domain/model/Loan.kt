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
    val monthlyEmi: Double,
    val dueDay: Int = 5,
    val totalMonths: Int,
    val remainingMonths: Int,
    val outstandingBalance: Double,
    val lastPaidYearMonth: String? = null,
    val notes: String = ""
) {
    val isPaidForCurrentMonth: Boolean
        get() = lastPaidYearMonth == YearMonth.now().toString()

    val isCompleted: Boolean get() = remainingMonths <= 0

    val progressRatio: Float
        get() = if (totalMonths > 0) {
            ((totalMonths - remainingMonths).toFloat() / totalMonths.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    val totalRemainingPayable: Double
        get() = (monthlyEmi * remainingMonths.coerceAtLeast(0)).coerceAtLeast(0.0)

    val nextDueDate: LocalDate
        get() {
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
