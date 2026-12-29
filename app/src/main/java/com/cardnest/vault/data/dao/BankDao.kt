package com.cardnest.vault.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import com.cardnest.vault.data.entity.BankEntity
import com.cardnest.vault.data.entity.BankVariantEntity
import kotlinx.coroutines.flow.Flow

data class BankWithVariantsRelation(
    @Embedded val bank: BankEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "bank_id"
    )
    val variants: List<BankVariantEntity>
)

@Dao
interface BankDao {

    @Transaction
    @Query("SELECT * FROM banks ORDER BY name ASC")
    fun observeBanksWithVariants(): Flow<List<BankWithVariantsRelation>>

    @Transaction
    @Query("SELECT * FROM banks ORDER BY name ASC")
    suspend fun getBanksWithVariantsOnce(): List<BankWithVariantsRelation>

    @Query("SELECT * FROM banks WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun getBankByName(name: String): BankEntity?

    @Query("SELECT COUNT(*) FROM banks")
    suspend fun getBankCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBank(bank: BankEntity): Long

    @Update
    suspend fun updateBank(bank: BankEntity)

    @Delete
    suspend fun deleteBank(bank: BankEntity)

    @Query("DELETE FROM banks WHERE id = :bankId")
    suspend fun deleteBankById(bankId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertVariant(variant: BankVariantEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertVariants(variants: List<BankVariantEntity>)

    @Update
    suspend fun updateVariant(variant: BankVariantEntity)

    @Query("DELETE FROM bank_variants WHERE id = :variantId")
    suspend fun deleteVariantById(variantId: Long)

    @Query("DELETE FROM bank_variants")
    suspend fun deleteAllVariants()

    @Query("DELETE FROM banks")
    suspend fun deleteAllBanks()
}
