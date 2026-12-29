package com.cardnest.vault.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.cardnest.vault.data.entity.LoanEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LoanDao {

    @Query("SELECT * FROM loans ORDER BY remaining_months DESC, due_day ASC, name ASC")
    fun observeAllLoans(): Flow<List<LoanEntity>>

    @Query("SELECT * FROM loans WHERE remaining_months > 0 ORDER BY due_day ASC")
    suspend fun getAllActiveLoansOnce(): List<LoanEntity>

    @Query("SELECT * FROM loans WHERE id = :loanId LIMIT 1")
    suspend fun getLoanById(loanId: Long): LoanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoan(loan: LoanEntity): Long

    @Update
    suspend fun updateLoan(loan: LoanEntity)

    @Query("DELETE FROM loans WHERE id = :loanId")
    suspend fun deleteLoanById(loanId: Long)

    @Query(
        """
        UPDATE loans
        SET paid_months = MIN(total_months, paid_months + 1),
            remaining_months = MAX(0, remaining_months - 1),
            outstanding_balance = MAX(0.0, outstanding_balance - :deductedAmount),
            last_paid_year_month = :paidYearMonth
        WHERE id = :loanId
        """
    )
    suspend fun markLoanEmiPaid(loanId: Long, paidYearMonth: String, deductedAmount: Double)

    @Query(
        """
        UPDATE loans
        SET paid_months = MAX(0, paid_months - 1),
            remaining_months = MIN(total_months, remaining_months + 1),
            outstanding_balance = MIN(principal_amount, outstanding_balance + :restoredAmount),
            last_paid_year_month = NULL
        WHERE id = :loanId
        """
    )
    suspend fun revertLoanEmiUnpaid(loanId: Long, restoredAmount: Double)

    @Query(
        """
        UPDATE loans
        SET paid_months = 0,
            remaining_months = total_months,
            outstanding_balance = principal_amount,
            last_paid_year_month = NULL,
            paid_installments_csv = ''
        WHERE id = :loanId
        """
    )
    suspend fun resetLoanCompletelyUnpaid(loanId: Long)

    @Query(
        """
        UPDATE loans
        SET paid_months = :paidMonths,
            remaining_months = :remainingMonths,
            outstanding_balance = :outstandingBalance,
            paid_installments_csv = :paidCsv,
            last_paid_year_month = :lastPaidYm
        WHERE id = :loanId
        """
    )
    suspend fun updateInstallmentState(
        loanId: Long,
        paidMonths: Int,
        remainingMonths: Int,
        outstandingBalance: Double,
        paidCsv: String,
        lastPaidYm: String?
    )

    @Query("DELETE FROM loans")
    suspend fun deleteAllLoans()
}
