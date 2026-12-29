package com.cardnest.vault.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Tracks a recurring subscription (streaming, cloud storage, apps, SaaS, etc.)
 * optionally linked to a credit card inside the SQLCipher AES-256 database.
 */
@Entity(tableName = "subscriptions")
data class SubscriptionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "amount")
    val amount: Double,

    @ColumnInfo(name = "billing_cycle", defaultValue = "'MONTHLY'")
    val billingCycle: String = "MONTHLY", // MONTHLY, QUARTERLY, YEARLY

    @ColumnInfo(name = "linked_card_id")
    val linkedCardId: Long? = null,

    @ColumnInfo(name = "next_renewal_epoch_day")
    val nextRenewalEpochDay: Long,

    @ColumnInfo(name = "category", defaultValue = "'Entertainment'")
    val category: String = "Entertainment",

    @ColumnInfo(name = "is_active", defaultValue = "1")
    val isActive: Boolean = true,

    @ColumnInfo(name = "auto_pay", defaultValue = "1")
    val autoPay: Boolean = true,

    @ColumnInfo(name = "notes", defaultValue = "''")
    val notes: String = ""
)
