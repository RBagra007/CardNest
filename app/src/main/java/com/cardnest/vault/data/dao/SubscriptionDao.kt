package com.cardnest.vault.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.cardnest.vault.data.entity.SubscriptionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SubscriptionDao {

    @Query("SELECT * FROM subscriptions ORDER BY is_active DESC, next_renewal_epoch_day ASC")
    fun observeAll(): Flow<List<SubscriptionEntity>>

    @Query("SELECT * FROM subscriptions WHERE is_active = 1 ORDER BY next_renewal_epoch_day ASC")
    suspend fun getAllActiveOnce(): List<SubscriptionEntity>

    @Query("SELECT * FROM subscriptions ORDER BY is_active DESC, next_renewal_epoch_day ASC")
    suspend fun getAllOnce(): List<SubscriptionEntity>

    @Query("SELECT * FROM subscriptions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SubscriptionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SubscriptionEntity): Long

    @Update
    suspend fun update(entity: SubscriptionEntity)

    @Query("DELETE FROM subscriptions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE subscriptions SET next_renewal_epoch_day = :nextEpochDay WHERE id = :id")
    suspend fun updateRenewalDate(id: Long, nextEpochDay: Long)

    @Query("UPDATE subscriptions SET is_active = :active WHERE id = :id")
    suspend fun setActive(id: Long, active: Boolean)
}
