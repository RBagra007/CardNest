package com.cardnest.vault.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Tracks a Loan on Credit Card, Personal Loan, Home Loan, Auto Loan, or Other Loan
 * inside the SQLCipher AES-256 encrypted local database, including 1st EMI date,
 * tenure, paid installments, and processing fee.
 */
@Entity(tableName = "loans")
data class LoanEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "lender_name")
    val lenderName: String,

    @ColumnInfo(name = "loan_type")
    val loanType: String, // CARD_LOAN, PERSONAL, HOME, AUTO, EDUCATION, GOLD, OTHER

    /**
     * Optional link to a CreditCardEntity.id when loan_type is CARD_LOAN (nullable, no hard FK
     * so deleting a card won't accidentally destroy a historical loan record).
     */
    @ColumnInfo(name = "linked_card_id")
    val linkedCardId: Long? = null,

    @ColumnInfo(name = "principal_amount")
    val principalAmount: Double,

    @ColumnInfo(name = "interest_rate_percent")
    val interestRatePercent: Double = 0.0,

    @ColumnInfo(name = "processing_fee", defaultValue = "0.0")
    val processingFee: Double = 0.0,

    @ColumnInfo(name = "monthly_emi")
    val monthlyEmi: Double,

    /**
     * Optional epoch-day (LocalDate.toEpochDay()) of the 1st EMI statement / debit date.
     */
    @ColumnInfo(name = "first_emi_epoch_day")
    val firstEmiEpochDay: Long? = null,

    @ColumnInfo(name = "due_day")
    val dueDay: Int = 5, // 1..31

    @ColumnInfo(name = "total_months")
    val totalMonths: Int,

    @ColumnInfo(name = "paid_months", defaultValue = "0")
    val paidMonths: Int = 0,

    @ColumnInfo(name = "remaining_months")
    val remainingMonths: Int,

    @ColumnInfo(name = "outstanding_balance")
    val outstandingBalance: Double,

    @ColumnInfo(name = "last_paid_year_month")
    val lastPaidYearMonth: String? = null,

    @ColumnInfo(name = "foreclosure_charge_percent", defaultValue = "2.0")
    val foreclosureChargePercent: Double = 2.0,

    @ColumnInfo(name = "paid_installments_csv", defaultValue = "''")
    val paidInstallmentsCsv: String = "",

    @ColumnInfo(name = "notes")
    val notes: String = "",

    @ColumnInfo(name = "created_at_epoch_ms")
    val createdAtEpochMs: Long = System.currentTimeMillis()
)
