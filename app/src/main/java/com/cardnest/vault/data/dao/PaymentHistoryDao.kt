package com.cardnest.vault.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.cardnest.vault.data.entity.PaymentHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PaymentHistoryDao {

    @Query("SELECT * FROM payment_history ORDER BY recorded_at_epoch_ms DESC LIMIT 200")
    fun observeRecentHistory(): Flow<List<PaymentHistoryEntity>>

    @Query("SELECT * FROM payment_history ORDER BY recorded_at_epoch_ms DESC")
    suspend fun getAllHistoryOnce(): List<PaymentHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: PaymentHistoryEntity): Long

    @Query(
        """
        DELETE FROM payment_history
        WHERE id = (
            SELECT id FROM payment_history
            WHERE item_type = :itemType AND ref_id = :refId
            ORDER BY recorded_at_epoch_ms DESC
            LIMIT 1
        )
        """
    )
    suspend fun deleteLatestForRef(itemType: String, refId: Long)

    @Query(
        """
        DELETE FROM payment_history
        WHERE item_type = :itemType AND ref_id = :refId
        """
    )
    suspend fun deleteAllForRef(itemType: String, refId: Long)

    @Query("DELETE FROM payment_history")
    suspend fun deleteAll()
}
