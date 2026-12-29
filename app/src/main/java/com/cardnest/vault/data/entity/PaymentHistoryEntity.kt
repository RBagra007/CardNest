package com.cardnest.vault.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Permanent local log of paid bills, card EMIs, and loan EMIs.
 * Supports removing the latest matching entry if a user taps Undo / Revert to Unpaid.
 */
@Entity(tableName = "payment_history")
data class PaymentHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "item_type")
    val itemType: String, // BILL, EMI, LOAN

    @ColumnInfo(name = "ref_id")
    val refId: Long,

    @ColumnInfo(name = "title")
    val title: String,

    @ColumnInfo(name = "subtitle")
    val subtitle: String = "",

    @ColumnInfo(name = "amount")
    val amount: Double,

    @ColumnInfo(name = "paid_epoch_day")
    val paidEpochDay: Long,

    @ColumnInfo(name = "due_epoch_day")
    val dueEpochDay: Long? = null,

    @ColumnInfo(name = "was_on_time")
    val wasOnTime: Boolean = true,

    @ColumnInfo(name = "recorded_at_epoch_ms")
    val recordedAtEpochMs: Long = System.currentTimeMillis()
)
