package com.cardnest.vault.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Saved master list of banks so users can organize cards into bank categories,
 * set each bank's default grace period after the statement date, and attach
 * bank-specific card variants.
 */
@Entity(
    tableName = "banks",
    indices = [Index(value = ["name"], unique = true)]
)
data class BankEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "name")
    val name: String,

    /**
     * Default number of days after the statement generation date until the bill due date.
     * Example: HDFC = 20, SBI = 20, ICICI = 18, Axis = 20, IDFC FIRST = 18, Amex = 15.
     */
    @ColumnInfo(name = "default_grace_days")
    val defaultGraceDays: Int = 20,

    @ColumnInfo(name = "color_preset_key")
    val colorPresetKey: String = "midnight",

    @ColumnInfo(name = "customer_care_number")
    val customerCareNumber: String = ""
)
