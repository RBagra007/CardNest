package com.cardnest.vault.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Saved card variant under a specific [BankEntity] (e.g., HDFC -> Infinia / Millennia / Regalia Gold).
 */
@Entity(
    tableName = "bank_variants",
    foreignKeys = [
        ForeignKey(
            entity = BankEntity::class,
            parentColumns = ["id"],
            childColumns = ["bank_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["bank_id"]),
        Index(value = ["bank_id", "variant_name"], unique = true)
    ]
)
data class BankVariantEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "bank_id")
    val bankId: Long,

    @ColumnInfo(name = "variant_name")
    val variantName: String,

    @ColumnInfo(name = "default_network")
    val defaultNetwork: String = "VISA",

    @ColumnInfo(name = "default_is_lifetime_free")
    val defaultIsLifetimeFree: Boolean = false,

    @ColumnInfo(name = "default_annual_fee")
    val defaultAnnualFee: Double = 0.0,

    @ColumnInfo(name = "default_waiver_target")
    val defaultWaiverTarget: Double = 0.0
)
