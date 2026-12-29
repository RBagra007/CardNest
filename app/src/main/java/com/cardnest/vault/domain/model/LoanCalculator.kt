package com.cardnest.vault.domain.model

import kotlin.math.min

data class AmortizationRow(
    val monthNumber: Int,
    val openingBalance: Double,
    val interestPaid: Double,
    val principalPaid: Double,
    val closingBalance: Double
)

data class PrepaymentImpact(
    val originalMonths: Int,
    val newMonths: Int,
    val monthsSaved: Int,
    val originalTotalInterest: Double,
    val newTotalInterest: Double,
    val interestSaved: Double,
    val schedule: List<AmortizationRow>
)

/**
 * Pure-Kotlin offline loan prepayment & amortization calculator.
 */
object LoanCalculator {

    fun calculatePrepayment(
        outstandingBalance: Double,
        annualInterestRatePercent: Double,
        monthlyEmi: Double,
        extraPrepayment: Double,
        maxMonths: Int = 360
    ): PrepaymentImpact {
        val original = simulate(outstandingBalance, annualInterestRatePercent, monthlyEmi, maxMonths)
        val reducedBalance = (outstandingBalance - extraPrepayment.coerceAtLeast(0.0)).coerceAtLeast(0.0)
        val withPrepay = simulate(reducedBalance, annualInterestRatePercent, monthlyEmi, maxMonths)

        return PrepaymentImpact(
            originalMonths = original.size,
            newMonths = withPrepay.size,
            monthsSaved = (original.size - withPrepay.size).coerceAtLeast(0),
            originalTotalInterest = original.sumOf { it.interestPaid },
            newTotalInterest = withPrepay.sumOf { it.interestPaid },
            interestSaved = (original.sumOf { it.interestPaid } - withPrepay.sumOf { it.interestPaid }).coerceAtLeast(0.0),
            schedule = withPrepay
        )
    }

    private fun simulate(
        startBalance: Double,
        annualRatePercent: Double,
        monthlyEmi: Double,
        maxMonths: Int
    ): List<AmortizationRow> {
        if (startBalance <= 0.01 || monthlyEmi <= 0.01) return emptyList()
        val monthlyRate = (annualRatePercent.coerceAtLeast(0.0) / 12.0) / 100.0
        var balance = startBalance
        val rows = mutableListOf<AmortizationRow>()

        for (month in 1..maxMonths) {
            if (balance <= 0.01) break
            val interest = balance * monthlyRate
            if (monthlyEmi <= interest && monthlyRate > 0.0) {
                // Prevent infinite loop if entered EMI cannot cover monthly interest
                break
            }
            val principalPart = min(balance, (monthlyEmi - interest).coerceAtLeast(0.0))
            val closing = (balance - principalPart).coerceAtLeast(0.0)
            rows.add(
                AmortizationRow(
                    monthNumber = month,
                    openingBalance = balance,
                    interestPaid = interest,
                    principalPaid = principalPart,
                    closingBalance = closing
                )
            )
            balance = closing
        }
        return rows
    }
}
