package com.cardnest.vault

import com.cardnest.vault.domain.model.BillingCycleCalculator
import com.cardnest.vault.domain.model.CardNetwork
import com.cardnest.vault.domain.model.CreditCard
import com.cardnest.vault.domain.model.UtilizationLevel
import com.cardnest.vault.domain.model.UtilizationSummary
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class BillingAndUtilizationTest {

    @Test
    fun advancesDueDateAcrossShortMonthsSafely() {
        val jan31 = LocalDate.of(2026, 1, 31)
        val febDue = BillingCycleCalculator.advanceToNextCycle(jan31, 31)
        assertEquals(LocalDate.of(2026, 2, 28), febDue)

        val marDue = BillingCycleCalculator.advanceToNextCycle(febDue, 31)
        assertEquals(LocalDate.of(2026, 3, 31), marDue)
    }

    @Test
    fun computesDueDateFromStatementAndBankGraceDays() {
        // Statement generated on 5th, bank gives 20 days → due on 25th
        val due = BillingCycleCalculator.computeDueDateFromStatement(
            statementDay = 5,
            graceDaysAfterStatement = 20,
            fromDate = LocalDate.of(2026, 12, 10)
        )
        assertEquals(LocalDate.of(2026, 12, 25), due)

        // Amex example: statement on 10th + 15 grace days = 25th
        val amexDue = BillingCycleCalculator.computeDueDateFromStatement(
            statementDay = 10,
            graceDaysAfterStatement = 15,
            fromDate = LocalDate.of(2026, 12, 26)
        )
        assertEquals(LocalDate.of(2027, 1, 25), amexDue)
    }

    @Test
    fun calculatesInterestFreeDaysForSpendingToday() {
        // Today is Dec 6, statement just generated on Dec 5 → next stmt is Jan 5 (+20d = Jan 25) = 50 days!
        val days = BillingCycleCalculator.interestFreeDaysIfSpentToday(
            statementDay = 5,
            graceDaysAfterStatement = 20,
            today = LocalDate.of(2026, 12, 6)
        )
        assertEquals(50L, days)
    }

    @Test
    fun computesUtilizationColorThresholdsAccurately() {
        val low = UtilizationSummary(totalLimit = 100_000.0, totalBilled = 20_000.0, totalUnbilled = 5_000.0)
        assertEquals(UtilizationLevel.HEALTHY, low.level)

        val mid = UtilizationSummary(totalLimit = 100_000.0, totalBilled = 30_000.0, totalUnbilled = 10_000.0)
        assertEquals(UtilizationLevel.CAUTION, mid.level)

        val high = UtilizationSummary(totalLimit = 100_000.0, totalBilled = 40_000.0, totalUnbilled = 20_000.0)
        assertEquals(UtilizationLevel.HIGH, high.level)
    }

    @Test
    fun detectsRuPayAndAmexNetworksOffline() {
        assertEquals(CardNetwork.RUPAY, CardNetwork.detectFromNumber("6070941234567890"))
        assertEquals(CardNetwork.AMEX, CardNetwork.detectFromNumber("378282246310005"))
        assertEquals(CardNetwork.MASTERCARD, CardNetwork.detectFromNumber("5412751234567890"))
        assertEquals(CardNetwork.VISA, CardNetwork.detectFromNumber("4532015112830366"))
    }

    @Test
    fun computesFeeWaiverAndLtfBehaviorSafely() {
        val paidCard = CreditCard(
            nickname = "Test Paid Card",
            bankName = "HDFC Bank",
            variantName = "Millennia",
            network = CardNetwork.VISA,
            cardholderName = "TEST USER",
            cardNumber = "4532015112830366",
            lastFour = "0366",
            expiryMonth = 8,
            expiryYear = 2029,
            statementDay = 1,
            graceDaysAfterStatement = 20,
            dueDay = 21,
            nextDueDate = LocalDate.of(2027, 1, 21),
            creditLimit = 200_000.0,
            isLifetimeFree = false,
            feeWaiverTarget = 100_000.0,
            annualSpendProgress = 65_000.0
        )
        assertEquals(0.65f, paidCard.feeWaiverProgressRatio, 0.001f)
        assertEquals(35_000.0, paidCard.remainingForFeeWaiver, 0.01)
        assertEquals("Fee", paidCard.feeBadgeLabel)

        val ltfCard = paidCard.copy(isLifetimeFree = true)
        assertEquals(0f, ltfCard.feeWaiverProgressRatio, 0.001f)
        assertEquals(0.0, ltfCard.remainingForFeeWaiver, 0.01)
        assertEquals("LTF", ltfCard.feeBadgeLabel)
    }

    @Test
    fun supportsOptionalCvvAndBillUndoState() {
        val noCvvCard = CreditCard(
            nickname = "No CVV",
            bankName = "SBI Card",
            network = CardNetwork.VISA,
            cardholderName = "USER",
            cardNumber = "4532015112830366",
            lastFour = "0366",
            expiryMonth = 8,
            expiryYear = 2029,
            statementDay = 5,
            dueDay = 25,
            nextDueDate = LocalDate.of(2027, 1, 25),
            creditLimit = 100_000.0
        )
        assertEquals(false, noCvvCard.hasCvv)
        assertEquals("Not saved", noCvvCard.maskedCvv)
        assertEquals(false, noCvvCard.canRevertToUnpaid)

        val withCvvAndUndo = noCvvCard.copy(
            cvv = "482",
            previousDueDate = LocalDate.of(2026, 12, 25),
            previousBilledBalance = 12_500.0
        )
        assertEquals(true, withCvvAndUndo.hasCvv)
        assertEquals("•••", withCvvAndUndo.maskedCvv)
        assertEquals(true, withCvvAndUndo.canRevertToUnpaid)
    }

    @Test
    fun computesLoanProgressAndRemainingPayable() {
        val loan = com.cardnest.vault.domain.model.Loan(
            name = "HDFC InstaLoan",
            lenderName = "HDFC Bank",
            loanType = com.cardnest.vault.domain.model.LoanType.CARD_LOAN,
            principalAmount = 120_000.0,
            interestRatePercent = 12.5,
            monthlyEmi = 10_700.0,
            dueDay = 5,
            totalMonths = 12,
            remainingMonths = 6,
            outstandingBalance = 62_000.0
        )
        assertEquals(0.5f, loan.progressRatio, 0.001f)
        assertEquals(64_200.0, loan.totalRemainingPayable, 0.01)
    }
}
