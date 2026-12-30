package com.cardnest.vault

import com.cardnest.vault.domain.model.CardNetwork
import com.cardnest.vault.domain.model.CreditCard
import com.cardnest.vault.domain.model.FinanceCalculators
import com.cardnest.vault.domain.model.RoiRecommendation
import com.cardnest.vault.domain.model.Subscription
import com.cardnest.vault.domain.model.SubscriptionCycle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class V3FeaturesTest {

    @Test
    fun buildsInstallmentScheduleAndParsesPaidCsv() {
        val paidSet = FinanceCalculators.parsePaidInstallmentsCsv("1, 3, invalid, -1, 5")
        assertEquals(setOf(1, 3, 5), paidSet)
        assertEquals("1,3,5", FinanceCalculators.formatPaidInstallmentsCsv(paidSet))

        val rows = FinanceCalculators.buildInstallmentSchedule(
            totalMonths = 6,
            monthlyEmi = 10_500.0,
            principalAmount = 60_000.0,
            annualInterestRatePercent = 12.0,
            firstEmiDate = LocalDate.of(2026, 9, 10),
            dueDay = 10,
            paidSet = setOf(1, 2)
        )
        assertEquals(6, rows.size)
        assertEquals(LocalDate.of(2026, 9, 10), rows[0].dueDate)
        assertEquals(LocalDate.of(2027, 2, 10), rows[5].dueDate)
        assertTrue(rows[0].isPaid)
        assertTrue(rows[1].isPaid)
        assertFalse(rows[2].isPaid)
        assertEquals(0.0, rows[5].closingBalance, 0.05)
    }

    @Test
    fun estimatesForeclosureWithEighteenPercentGst() {
        val est = FinanceCalculators.estimateForeclosure(
            remainingPrincipal = 100_000.0,
            foreclosurePercent = 3.0,
            remainingEmisTotal = 112_000.0
        )
        assertEquals(3_000.0, est.foreclosureCharge, 0.01)
        assertEquals(540.0, est.gstOnCharge, 0.01)
        assertEquals(103_540.0, est.totalClosureCost, 0.01)
        assertEquals(8_460.0, est.netSavings, 0.01)
        assertTrue(est.isWorthClosing)
    }

    @Test
    fun computesCardNetValueRoiAndForexComparison() {
        val highFeeCard = CreditCard(
            id = 1L,
            nickname = "Premium",
            bankName = "HDFC",
            network = CardNetwork.VISA,
            cardholderName = "Raman",
            cardNumber = "4111111111111111",
            lastFour = "1111",
            expiryMonth = 12,
            expiryYear = 2029,
            statementDay = 10,
            dueDay = 30,
            nextDueDate = LocalDate.of(2027, 1, 10),
            creditLimit = 300_000.0,
            isLifetimeFree = false,
            annualFee = 2_500.0,
            rewardPoints = 4_000L,
            pointValueInr = 0.5,
            annualCashbackEarned = 1_500.0,
            domesticLoungeUsed = 2,
            domesticLoungeValueInr = 1_000.0,
            forexMarkupPercent = 2.0
        )
        val roi = FinanceCalculators.calculateCardRoi(highFeeCard)
        assertEquals(2_950.0, roi.effectiveFeeWithGst, 0.01)
        assertEquals(5_500.0, roi.totalBenefits, 0.01)
        assertEquals(2_550.0, roi.netAnnualValue, 0.01)
        assertEquals(RoiRecommendation.KEEP, roi.recommendation)

        val zeroForexCard = highFeeCard.copy(id = 2L, nickname = "Travel", forexMarkupPercent = 0.0)
        val quotes = FinanceCalculators.compareForexCards(listOf(highFeeCard, zeroForexCard), 100_000.0)
        assertEquals(2L, quotes[0].card.id)
        assertEquals(0.0, quotes[0].totalExtraFee, 0.01)
        assertEquals(2_360.0, quotes[1].totalExtraFee, 0.01)
    }

    @Test
    fun computesSubscriptionEquivalentsAndMonthlySpendCapAlerts() {
        val yearly = Subscription(
            name = "Prime",
            amount = 1_499.0,
            billingCycle = SubscriptionCycle.YEARLY,
            nextRenewalDate = LocalDate.of(2027, 1, 15)
        )
        assertEquals(1499.0 / 12.0, yearly.monthlyEquivalent, 0.01)
        assertEquals(LocalDate.of(2028, 1, 15), yearly.advancedRenewalDate())

        val cappedCard = CreditCard(
            id = 3L,
            nickname = "Daily",
            bankName = "ICICI",
            network = CardNetwork.MASTERCARD,
            cardholderName = "Raman",
            cardNumber = "5111111111111111",
            lastFour = "1111",
            expiryMonth = 12,
            expiryYear = 2029,
            statementDay = 15,
            dueDay = 5,
            nextDueDate = LocalDate.of(2027, 1, 5),
            creditLimit = 100_000.0,
            monthlySpendCap = 20_000.0,
            currentMonthSpend = 17_000.0,
            spendCapYearMonth = YearMonth.now().toString()
        )
        assertTrue(cappedCard.isSpendCapWarning)
        assertFalse(cappedCard.isSpendCapExceeded)
        assertTrue(cappedCard.copy(currentMonthSpend = 20_500.0).isSpendCapExceeded)
    }

    @Test
    fun enforcesMinimumUpcomingDueDateFloorOnBillUnpaid() {
        val today = LocalDate.of(2026, 12, 30)
        // Paid 3 months ahead (nextDue = Apr 10, 2027) -> can step back to Mar, Feb, Jan
        assertTrue(
            com.cardnest.vault.domain.model.BillingCycleCalculator.canStepBillUnpaid(
                currentDueDate = LocalDate.of(2027, 4, 10),
                dueDay = 10,
                previousDueDate = null,
                today = today
            )
        )
        // At current upcoming cycle (nextDue = Jan 10, 2027) -> previous is Dec 10, 2026 (< today) -> STOP!
        assertFalse(
            com.cardnest.vault.domain.model.BillingCycleCalculator.canStepBillUnpaid(
                currentDueDate = LocalDate.of(2027, 1, 10),
                dueDay = 10,
                previousDueDate = null,
                today = today
            )
        )
        // Immediate 1-step undo when previousDueDate was explicitly saved -> allowed
        assertTrue(
            com.cardnest.vault.domain.model.BillingCycleCalculator.canStepBillUnpaid(
                currentDueDate = LocalDate.of(2027, 2, 10),
                dueDay = 10,
                previousDueDate = LocalDate.of(2027, 1, 10),
                today = today
            )
        )
    }

    @Test
    fun autoCalculatesLoanTenurePaidRemainingAndLastEmiDate() {
        // Start date 2026-08-05, today = 2026-12-30 -> Aug, Sep, Oct, Nov, Dec (5 EMIs paid)
        val plan = FinanceCalculators.autoCalculateLoanPlan(
            firstEmiDate = LocalDate.of(2026, 8, 5),
            principalAmount = 120_000.0,
            monthlyEmi = 10_000.0,
            annualInterestRatePercent = 0.0,
            processingFee = 500.0,
            overrideTotalMonths = null,
            today = LocalDate.of(2026, 12, 30)
        )
        assertEquals(12, plan.totalMonths)
        assertEquals(5, plan.paidMonths)
        assertEquals(7, plan.remainingMonths)
        assertEquals(LocalDate.of(2027, 1, 5), plan.nextDueDate)
        assertEquals(LocalDate.of(2027, 7, 5), plan.lastEmiDate)
        assertEquals(120_500.0, plan.totalPayable, 0.01)
        assertEquals(70_000.0, plan.estimatedOutstandingBalance, 0.01)
    }
}
