package com.cardnest.vault.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity representing a single credit card stored in the SQLCipher AES-256 database.
 *
 * SECURITY NOTE:
 * CVV/CVC is strictly optional, stored ONLY inside this SQLCipher AES-256 encrypted local
 * database, never logged, never shown in notifications, and never auto-captured by OCR.
 */
@Entity(tableName = "credit_cards")
data class CreditCardEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "nickname")
    val nickname: String,

    @ColumnInfo(name = "bank_name")
    val bankName: String,

    @ColumnInfo(name = "variant_name", defaultValue = "")
    val variantName: String = "",

    @ColumnInfo(name = "network")
    val network: String, // VISA, MASTERCARD, RUPAY, AMEX, OTHER

    @ColumnInfo(name = "cardholder_name")
    val cardholderName: String,

    @ColumnInfo(name = "card_number")
    val cardNumber: String, // Digits only; stored inside SQLCipher AES-256 encrypted DB

    @ColumnInfo(name = "last_four")
    val lastFour: String,

    @ColumnInfo(name = "cvv", defaultValue = "")
    val cvv: String = "", // Optional; encrypted at rest by SQLCipher, hidden by default in UI

    @ColumnInfo(name = "expiry_month")
    val expiryMonth: Int, // 1..12

    @ColumnInfo(name = "expiry_year")
    val expiryYear: Int, // Full 4-digit year, e.g., 2029

    @ColumnInfo(name = "statement_day")
    val statementDay: Int, // 1..31

    /**
     * Bank/card-specific number of days after the statement generation date until bill due date.
     * Example: 15, 18, 20, 21, or 25 days.
     */
    @ColumnInfo(name = "grace_days_after_statement", defaultValue = "20")
    val graceDaysAfterStatement: Int = 20,

    /**
     * When true, the bill due date is automatically derived from statement day + grace days.
     */
    @ColumnInfo(name = "auto_calc_due_date", defaultValue = "1")
    val autoCalcDueDate: Boolean = true,

    @ColumnInfo(name = "due_day")
    val dueDay: Int, // 1..31

    /**
     * Epoch-day (LocalDate.toEpochDay()) of the next due date this billing cycle tracks.
     * Advancing a bill ("Mark Bill Paid") moves this forward by one billing month.
     */
    @ColumnInfo(name = "next_due_epoch_day")
    val nextDueEpochDay: Long,

    @ColumnInfo(name = "last_paid_epoch_day")
    val lastPaidEpochDay: Long? = null,

    /**
     * Snapshot saved on "Mark Bill Paid" so users can undo an accidental tap and restore unpaid status.
     */
    @ColumnInfo(name = "previous_due_epoch_day")
    val previousDueEpochDay: Long? = null,

    @ColumnInfo(name = "previous_billed_balance")
    val previousBilledBalance: Double? = null,

    @ColumnInfo(name = "credit_limit")
    val creditLimit: Double,

    @ColumnInfo(name = "billed_balance")
    val billedBalance: Double = 0.0,

    @ColumnInfo(name = "unbilled_balance")
    val unbilledBalance: Double = 0.0,

    /**
     * True if the card is Lifetime Free (LTF); false if it carries an annual fee.
     */
    @ColumnInfo(name = "is_lifetime_free", defaultValue = "0")
    val isLifetimeFree: Boolean = false,

    @ColumnInfo(name = "annual_fee")
    val annualFee: Double = 0.0,

    /**
     * Optional epoch-day (LocalDate.toEpochDay()) of the next annual fee renewal date.
     */
    @ColumnInfo(name = "annual_fee_epoch_day")
    val annualFeeEpochDay: Long? = null,

    @ColumnInfo(name = "fee_waiver_target")
    val feeWaiverTarget: Double = 0.0,

    @ColumnInfo(name = "annual_spend_progress")
    val annualSpendProgress: Double = 0.0,

    @ColumnInfo(name = "is_active", defaultValue = "1")
    val isActive: Boolean = true,

    @ColumnInfo(name = "color_preset_key")
    val colorPresetKey: String,

    @ColumnInfo(name = "lounge_access_notes")
    val loungeAccessNotes: String = "",

    @ColumnInfo(name = "benefits_notes")
    val benefitsNotes: String = "",

    @ColumnInfo(name = "reward_milestones")
    val rewardMilestones: String = "",

    @ColumnInfo(name = "customer_care_number")
    val customerCareNumber: String = "",

    @ColumnInfo(name = "best_category", defaultValue = "'General'")
    val bestCategory: String = "General",

    @ColumnInfo(name = "reward_points", defaultValue = "0")
    val rewardPoints: Long = 0L,

    @ColumnInfo(name = "point_value_inr", defaultValue = "0.25")
    val pointValueInr: Double = 0.25,

    @ColumnInfo(name = "reward_expiry_epoch_day")
    val rewardExpiryEpochDay: Long? = null,

    @ColumnInfo(name = "domestic_lounge_total", defaultValue = "0")
    val domesticLoungeTotal: Int = 0,

    @ColumnInfo(name = "domestic_lounge_used", defaultValue = "0")
    val domesticLoungeUsed: Int = 0,

    @ColumnInfo(name = "intl_lounge_total", defaultValue = "0")
    val intlLoungeTotal: Int = 0,

    @ColumnInfo(name = "intl_lounge_used", defaultValue = "0")
    val intlLoungeUsed: Int = 0,

    @ColumnInfo(name = "lounge_reset_period", defaultValue = "'Quarterly'")
    val loungeResetPeriod: String = "Quarterly",

    @ColumnInfo(name = "forex_markup_percent", defaultValue = "3.5")
    val forexMarkupPercent: Double = 3.5,

    @ColumnInfo(name = "monthly_spend_cap", defaultValue = "0.0")
    val monthlySpendCap: Double = 0.0,

    @ColumnInfo(name = "current_month_spend", defaultValue = "0.0")
    val currentMonthSpend: Double = 0.0,

    @ColumnInfo(name = "spend_cap_year_month", defaultValue = "''")
    val spendCapYearMonth: String = "",

    @ColumnInfo(name = "annual_cashback_earned", defaultValue = "0.0")
    val annualCashbackEarned: Double = 0.0,

    @ColumnInfo(name = "domestic_lounge_value_inr", defaultValue = "1000.0")
    val domesticLoungeValueInr: Double = 1000.0,

    @ColumnInfo(name = "intl_lounge_value_inr", defaultValue = "2500.0")
    val intlLoungeValueInr: Double = 2500.0,

    @ColumnInfo(name = "created_at_epoch_ms")
    val createdAtEpochMs: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "updated_at_epoch_ms")
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)
