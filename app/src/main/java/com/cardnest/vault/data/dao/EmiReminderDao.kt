package com.cardnest.vault.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.cardnest.vault.data.entity.EmiReminderEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EmiReminderDao {

    @Query("SELECT * FROM emi_reminders WHERE card_id = :cardId ORDER BY due_day ASC, name ASC")
    fun observeEmisForCard(cardId: Long): Flow<List<EmiReminderEntity>>

    @Query("SELECT * FROM emi_reminders WHERE remaining_months > 0 ORDER BY due_day ASC")
    suspend fun getAllActiveEmisOnce(): List<EmiReminderEntity>

    @Query("SELECT * FROM emi_reminders WHERE remaining_months > 0 ORDER BY due_day ASC")
    fun observeAllActiveEmis(): Flow<List<EmiReminderEntity>>

    @Query("SELECT * FROM emi_reminders ORDER BY due_day ASC, name ASC")
    fun observeAllEmis(): Flow<List<EmiReminderEntity>>

    @Query("SELECT * FROM emi_reminders WHERE id = :emiId LIMIT 1")
    suspend fun getEmiById(emiId: Long): EmiReminderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmi(emi: EmiReminderEntity): Long

    @Update
    suspend fun updateEmi(emi: EmiReminderEntity)

    @Delete
    suspend fun deleteEmi(emi: EmiReminderEntity)

    @Query("DELETE FROM emi_reminders WHERE id = :emiId")
    suspend fun deleteEmiById(emiId: Long)

    @Query(
        """
        UPDATE emi_reminders
        SET paid_months = MIN(total_months, paid_months + 1),
            remaining_months = MAX(0, remaining_months - 1),
            last_paid_year_month = :paidYearMonth
        WHERE id = :emiId
        """
    )
    suspend fun markEmiPaid(emiId: Long, paidYearMonth: String)

    @Query(
        """
        UPDATE emi_reminders
        SET paid_months = MAX(0, paid_months - 1),
            remaining_months = MIN(total_months, remaining_months + 1),
            last_paid_year_month = NULL
        WHERE id = :emiId
        """
    )
    suspend fun revertEmiUnpaid(emiId: Long)

    @Query(
        """
        UPDATE emi_reminders
        SET paid_months = 0,
            remaining_months = total_months,
            last_paid_year_month = NULL,
            paid_installments_csv = ''
        WHERE id = :emiId
        """
    )
    suspend fun resetEmiCompletelyUnpaid(emiId: Long)

    @Query(
        """
        UPDATE emi_reminders
        SET paid_months = :paidMonths,
            remaining_months = :remainingMonths,
            paid_installments_csv = :paidCsv,
            last_paid_year_month = :lastPaidYm
        WHERE id = :emiId
        """
    )
    suspend fun updateInstallmentState(
        emiId: Long,
        paidMonths: Int,
        remainingMonths: Int,
        paidCsv: String,
        lastPaidYm: String?
    )

    @Query("DELETE FROM emi_reminders")
    suspend fun deleteAllEmis()
}
