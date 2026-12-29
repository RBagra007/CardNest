package com.cardnest.vault.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.cardnest.vault.data.entity.CreditCardEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CreditCardDao {

    @Query("SELECT * FROM credit_cards ORDER BY next_due_epoch_day ASC, nickname ASC")
    fun observeAllCards(): Flow<List<CreditCardEntity>>

    @Query("SELECT * FROM credit_cards ORDER BY next_due_epoch_day ASC, nickname ASC")
    suspend fun getAllCardsOnce(): List<CreditCardEntity>

    @Query("SELECT * FROM credit_cards WHERE id = :cardId LIMIT 1")
    fun observeCardById(cardId: Long): Flow<CreditCardEntity?>

    @Query("SELECT * FROM credit_cards WHERE id = :cardId LIMIT 1")
    suspend fun getCardById(cardId: Long): CreditCardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCard(card: CreditCardEntity): Long

    @Update
    suspend fun updateCard(card: CreditCardEntity)

    @Delete
    suspend fun deleteCard(card: CreditCardEntity)

    @Query("DELETE FROM credit_cards WHERE id = :cardId")
    suspend fun deleteCardById(cardId: Long)

    @Query(
        """
        UPDATE credit_cards
        SET billed_balance = :billedBalance,
            unbilled_balance = :unbilledBalance,
            updated_at_epoch_ms = :updatedAt
        WHERE id = :cardId
        """
    )
    suspend fun updateBalances(
        cardId: Long,
        billedBalance: Double,
        unbilledBalance: Double,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query(
        """
        UPDATE credit_cards
        SET previous_due_epoch_day = next_due_epoch_day,
            previous_billed_balance = billed_balance,
            next_due_epoch_day = :nextDueEpochDay,
            last_paid_epoch_day = :paidEpochDay,
            billed_balance = 0.0,
            updated_at_epoch_ms = :updatedAt
        WHERE id = :cardId
        """
    )
    suspend fun markBillPaidAndAdvanceCycle(
        cardId: Long,
        nextDueEpochDay: Long,
        paidEpochDay: Long,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query(
        """
        UPDATE credit_cards
        SET next_due_epoch_day = :restoredDueEpochDay,
            billed_balance = :restoredBilledBalance,
            last_paid_epoch_day = NULL,
            previous_due_epoch_day = NULL,
            previous_billed_balance = NULL,
            updated_at_epoch_ms = :updatedAt
        WHERE id = :cardId
        """
    )
    suspend fun revertBillToUnpaid(
        cardId: Long,
        restoredDueEpochDay: Long,
        restoredBilledBalance: Double,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query(
        """
        UPDATE credit_cards
        SET annual_spend_progress = :annualSpend,
            updated_at_epoch_ms = :updatedAt
        WHERE id = :cardId
        """
    )
    suspend fun updateAnnualSpendProgress(
        cardId: Long,
        annualSpend: Double,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query(
        """
        UPDATE credit_cards
        SET domestic_lounge_used = :domesticUsed,
            intl_lounge_used = :intlUsed,
            updated_at_epoch_ms = :updatedAt
        WHERE id = :cardId
        """
    )
    suspend fun updateLoungeUsed(
        cardId: Long,
        domesticUsed: Int,
        intlUsed: Int,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query(
        """
        UPDATE credit_cards
        SET reward_points = :points,
            updated_at_epoch_ms = :updatedAt
        WHERE id = :cardId
        """
    )
    suspend fun updateRewardPoints(
        cardId: Long,
        points: Long,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query(
        """
        UPDATE credit_cards
        SET current_month_spend = :monthSpend,
            spend_cap_year_month = :yearMonth,
            updated_at_epoch_ms = :updatedAt
        WHERE id = :cardId
        """
    )
    suspend fun updateMonthlySpend(
        cardId: Long,
        monthSpend: Double,
        yearMonth: String,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query(
        """
        UPDATE credit_cards
        SET annual_cashback_earned = :cashback,
            updated_at_epoch_ms = :updatedAt
        WHERE id = :cardId
        """
    )
    suspend fun updateAnnualCashback(
        cardId: Long,
        cashback: Double,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM credit_cards")
    suspend fun deleteAllCards()
}
