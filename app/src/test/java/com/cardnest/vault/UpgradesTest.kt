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
}
