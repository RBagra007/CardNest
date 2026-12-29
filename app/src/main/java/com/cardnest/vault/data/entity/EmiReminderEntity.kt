package com.cardnest.vault.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tracks a single active EMI plan associated with a [CreditCardEntity].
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

    @ColumnInfo(name = "due_day")
    val dueDay: Int, // 1..31

    @ColumnInfo(name = "remaining_months")
    val remainingMonths: Int,

    @ColumnInfo(name = "last_paid_year_month")
    val lastPaidYearMonth: String? = null // e.g., "2026-12"
)
