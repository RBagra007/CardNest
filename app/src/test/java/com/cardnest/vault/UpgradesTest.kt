package com.cardnest.vault

import com.cardnest.vault.domain.model.BankSmsParser
import com.cardnest.vault.domain.model.LoanCalculator
import com.cardnest.vault.domain.model.UtilizationSummary
import com.cardnest.vault.security.VaultBackupCrypto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class UpgradesTest {

    @Test
    fun parsesIndianBankBillStatementSmsOffline() {
        val sms = "Alert: Statement generated for your HDFC Bank Card XX4821. Total Amt Due: Rs. 18,450.75. Due date: 25-Jan-2027."
        val parsed = BankSmsParser.parse(sms)
        assertEquals("4821", parsed.lastFour)
        assertEquals(18450.75, parsed.amount ?: 0.0, 0.01)
        assertEquals(LocalDate.of(2027, 1, 25), parsed.dueDate)
        assertTrue(parsed.isBillStatement)
    }

    @Test
    fun parsesSpendSmsOffline() {
        val sms = "INR 2,500.00 spent on ICICI Card ending 9012 on 29/12/2026 at Amazon."
        val parsed = BankSmsParser.parse(sms)
        assertEquals("9012", parsed.lastFour)
        assertEquals(2500.0, parsed.amount ?: 0.0, 0.01)
        assertFalse(parsed.isBillStatement)
    }

    @Test
    fun calculatesLoanPrepaymentInterestAndMonthsSaved() {
        val impact = LoanCalculator.calculatePrepayment(
            outstandingBalance = 100_000.0,
            annualInterestRatePercent = 12.0,
            monthlyEmi = 5_000.0,
            extraPrepayment = 25_000.0
        )
        assertTrue(impact.monthsSaved > 0)
        assertTrue(impact.interestSaved > 0.0)
        assertTrue(impact.newMonths < impact.originalMonths)
    }

    @Test
    fun encryptsAndDecryptsVaultBackupWithPassword() {
        val secret = """{"cards":[{"nickname":"Test Card"}]}""".toByteArray(Charsets.UTF_8)
        val encrypted = VaultBackupCrypto.encrypt(secret, "StrongPass#123".toCharArray())
        val decrypted = VaultBackupCrypto.decrypt(encrypted, "StrongPass#123".toCharArray())
        assertEquals(String(secret, Charsets.UTF_8), String(decrypted, Charsets.UTF_8))
    }

    @Test
    fun computesAmountToDropBelow30PercentUtilization() {
        val overLimit = UtilizationSummary(totalLimit = 100_000.0, totalBilled = 40_000.0, totalUnbilled = 5_000.0)
        assertEquals(16_000.0, overLimit.amountToReachHealthyUtilization, 0.01)

        val healthy = UtilizationSummary(totalLimit = 100_000.0, totalBilled = 20_000.0, totalUnbilled = 5_000.0)
        assertEquals(0.0, healthy.amountToReachHealthyUtilization, 0.01)
    }

    @Test
    fun computesCardEmiScheduleFromFirstEmiDateAndTenure() {
        val emi = com.cardnest.vault.domain.model.EmiReminder(
            cardId = 1L,
            name = "iPhone 16 No-Cost EMI",
            monthlyAmount = 6_000.0,
            principalAmount = 36_000.0,
            processingFee = 299.0,
            firstEmiDate = LocalDate.of(2026, 10, 5),
            dueDay = 5,
            totalMonths = 6,
            paidMonths = 2,
            remainingMonths = 4
        )
        assertEquals(LocalDate.of(2026, 12, 5), emi.nextDueDate)
        assertEquals(LocalDate.of(2027, 3, 5), emi.endDate)
        assertEquals(36_299.0, emi.totalPayable, 0.01)
        assertEquals(24_000.0, emi.totalRemainingPayable, 0.01)
        assertEquals(true, emi.hasAnyPaid)
        assertEquals(2f / 6f, emi.progressRatio, 0.001f)
    }

    @Test
    fun computesLoanScheduleAndInterestCostFromFirstEmiDate() {
        val loan = com.cardnest.vault.domain.model.Loan(
            name = "Personal Loan",
            lenderName = "HDFC Bank",
            loanType = com.cardnest.vault.domain.model.LoanType.PERSONAL,
            principalAmount = 100_000.0,
            interestRatePercent = 12.0,
            processingFee = 1_500.0,
            monthlyEmi = 9_000.0,
            firstEmiDate = LocalDate.of(2026, 8, 10),
            dueDay = 10,
            totalMonths = 12,
            paidMonths = 3,
            remainingMonths = 9,
            outstandingBalance = 75_000.0
        )
        assertEquals(LocalDate.of(2026, 11, 10), loan.nextDueDate)
        assertEquals(LocalDate.of(2027, 7, 10), loan.endDate)
        assertEquals(109_500.0, loan.totalPayable, 0.01)
        assertEquals(8_000.0, loan.totalInterestCost, 0.01)
    }
}
