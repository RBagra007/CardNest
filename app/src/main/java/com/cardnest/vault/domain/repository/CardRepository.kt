package com.cardnest.vault.domain.repository

import com.cardnest.vault.domain.model.BankCardVariant
import com.cardnest.vault.domain.model.BankProfile
import com.cardnest.vault.domain.model.CreditCard
import com.cardnest.vault.domain.model.EmiReminder
import com.cardnest.vault.domain.model.Loan
import com.cardnest.vault.domain.model.PaymentRecord
import com.cardnest.vault.domain.model.Subscription
import kotlinx.coroutines.flow.Flow

interface CardRepository {
    fun observeAllCards(): Flow<List<CreditCard>>
    suspend fun getAllCardsOnce(): List<CreditCard>
    fun observeCardById(cardId: Long): Flow<CreditCard?>
    suspend fun getCardById(cardId: Long): CreditCard?
    suspend fun saveCard(card: CreditCard): Long
    suspend fun deleteCard(cardId: Long)
    suspend fun updateBalances(cardId: Long, billedBalance: Double, unbilledBalance: Double)
    suspend fun updateAnnualSpendProgress(cardId: Long, annualSpend: Double)
    suspend fun updateMonthlySpend(cardId: Long, monthSpend: Double, yearMonth: String)
    suspend fun updateAnnualCashback(cardId: Long, cashback: Double)
    suspend fun updateLoungeUsed(cardId: Long, domesticUsed: Int, intlUsed: Int)
    suspend fun updateRewardPoints(cardId: Long, points: Long)
    suspend fun markBillPaidAndAdvanceCycle(cardId: Long): CreditCard?
    suspend fun revertBillToUnpaid(cardId: Long): CreditCard?
    suspend fun markBillCompletelyUnpaid(cardId: Long, dueDate: java.time.LocalDate, billedBalance: Double): CreditCard?

    fun observeEmisForCard(cardId: Long): Flow<List<EmiReminder>>
    fun observeAllActiveEmis(): Flow<List<EmiReminder>>
    fun observeAllEmis(): Flow<List<EmiReminder>>
    suspend fun getAllActiveEmisOnce(): List<EmiReminder>
    suspend fun saveEmi(emi: EmiReminder): Long
    suspend fun deleteEmi(emiId: Long)
    suspend fun markEmiPaid(emiId: Long)
    suspend fun revertEmiUnpaid(emiId: Long)
    suspend fun resetEmiCompletelyUnpaid(emiId: Long)
    suspend fun toggleEmiInstallment(emiId: Long, installmentNumber: Int)

    // Saved Banks & Card Variants master list
    suspend fun ensureDefaultBanksSeeded()
    fun observeBanksWithVariants(): Flow<List<BankProfile>>
    suspend fun getBanksWithVariantsOnce(): List<BankProfile>
    suspend fun saveBank(bank: BankProfile): Long
    suspend fun deleteBank(bankId: Long)
    suspend fun saveVariant(variant: BankCardVariant): Long
    suspend fun deleteVariant(variantId: Long)

    // Loans (Loan on Credit Card, Personal Loan, Home, Auto, etc.)
    fun observeAllLoans(): Flow<List<Loan>>
    suspend fun getAllActiveLoansOnce(): List<Loan>
    suspend fun saveLoan(loan: Loan): Long
    suspend fun deleteLoan(loanId: Long)
    suspend fun markLoanEmiPaid(loanId: Long)
    suspend fun revertLoanEmiUnpaid(loanId: Long)
    suspend fun resetLoanCompletelyUnpaid(loanId: Long)
    suspend fun toggleLoanInstallment(loanId: Long, installmentNumber: Int)

    // Recurring Subscriptions
    fun observeAllSubscriptions(): Flow<List<Subscription>>
    suspend fun getAllActiveSubscriptionsOnce(): List<Subscription>
    suspend fun getAllSubscriptionsOnce(): List<Subscription>
    suspend fun saveSubscription(subscription: Subscription): Long
    suspend fun deleteSubscription(subscriptionId: Long)
    suspend fun markSubscriptionRenewed(subscriptionId: Long)
    suspend fun setSubscriptionActive(subscriptionId: Long, active: Boolean)

    // Payment History Log
    fun observePaymentHistory(): Flow<List<PaymentRecord>>
    suspend fun getAllPaymentHistoryOnce(): List<PaymentRecord>
    suspend fun insertPaymentRecord(record: PaymentRecord)

    suspend fun wipeAllVaultData()
}
