package com.cardnest.vault.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tracks a full credit card EMI plan associated with a [CreditCardEntity],
 * including 1st EMI statement date, tenure, paid/remaining installments,
 * principal, interest rate, processing fee, and notes.
 */
@Entity(
    tableName = "emi_reminders",
    foreignKeys = [
        ForeignKey(
            entity = CreditCardEntity::class,
            parentColumns = ["id"],
            childColumns = ["card_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["card_id"])]
)
data class EmiReminderEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "card_id")
    val cardId: Long,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "monthly_amount")
    val monthlyAmount: Double,

    @ColumnInfo(name = "principal_amount", defaultValue = "0.0")
    val principalAmount: Double = 0.0,

    @ColumnInfo(name = "interest_rate_percent", defaultValue = "0.0")
    val interestRatePercent: Double = 0.0,

    @ColumnInfo(name = "processing_fee", defaultValue = "0.0")
    val processingFee: Double = 0.0,

    /**
     * Optional epoch-day (LocalDate.toEpochDay()) of the 1st EMI statement date.
     */
    @ColumnInfo(name = "first_emi_epoch_day")
    val firstEmiEpochDay: Long? = null,

    @ColumnInfo(name = "due_day")
    val dueDay: Int, // 1..31

    @ColumnInfo(name = "total_months", defaultValue = "1")
    val totalMonths: Int = 1,

    @ColumnInfo(name = "paid_months", defaultValue = "0")
    val paidMonths: Int = 0,

    @ColumnInfo(name = "remaining_months")
    val remainingMonths: Int,

    @ColumnInfo(name = "last_paid_year_month")
    val lastPaidYearMonth: String? = null, // e.g., "2026-12"

    @ColumnInfo(name = "foreclosure_charge_percent", defaultValue = "3.0")
    val foreclosureChargePercent: Double = 3.0,

    @ColumnInfo(name = "paid_installments_csv", defaultValue = "''")
    val paidInstallmentsCsv: String = "",

    @ColumnInfo(name = "notes", defaultValue = "''")
    val notes: String = ""
)
